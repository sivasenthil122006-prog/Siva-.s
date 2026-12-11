package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Doctor
import com.example.data.model.SymptomGuide
import com.example.i18n.AppLanguage
import com.example.i18n.LocalStrings
import com.example.ui.components.DoctorCard
import com.example.ui.components.RankingFormulaDialog
import com.example.ui.viewmodel.DoctorSortMode
import com.example.ui.viewmodel.MediFindViewModel
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    viewModel: MediFindViewModel,
    selectedLanguage: AppLanguage,
    onOpenDoctorProfile: (String) -> Unit,
    contentPadding: PaddingValues
) {
    val strings = LocalStrings.current
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedSymptom by viewModel.selectedSymptom.collectAsStateWithLifecycle()
    val selectedSpecialty by viewModel.selectedSpecialty.collectAsStateWithLifecycle()
    val sortMode by viewModel.sortMode.collectAsStateWithLifecycle()
    val doctorsState by viewModel.rankedDoctors.collectAsStateWithLifecycle()

    var showGeneralFormulaDialog by remember { mutableStateOf(false) }
    var rankingDialogDoctor by remember { mutableStateOf<Doctor?>(null) }

    if (showGeneralFormulaDialog || rankingDialogDoctor != null) {
        RankingFormulaDialog(
            doctor = rankingDialogDoctor,
            onDismiss = {
                showGeneralFormulaDialog = false
                rankingDialogDoctor = null
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    placeholder = { Text(strings.searchHint) },
                    leadingIcon = {
                        Icon(imageVector = Icons.Filled.Search, contentDescription = strings.navSearch)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty() || selectedSpecialty != null) {
                            IconButton(onClick = { viewModel.clearSpecialtyFilter() }) {
                                Icon(imageVector = Icons.Filled.Close, contentDescription = strings.clearFilter)
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("smart_search_input")
                )
            }

            // Symptom quick-select chips
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(SymptomGuide.items, key = { it.id }) { symptom ->
                        val isSelected = selectedSpecialty.equals(symptom.specialistKey, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) viewModel.clearSpecialtyFilter()
                                else viewModel.applySymptomSuggestion(symptom)
                            },
                            label = { Text(symptom.localizedLabel(selectedLanguage)) },
                            modifier = Modifier.testTag("search_symptom_${symptom.id}")
                        )
                    }
                }
            }

            // Smart Specialist Recommendation Banner
            if (selectedSymptom != null || selectedSpecialty != null) {
                item {
                    val symptomLabel = selectedSymptom?.localizedLabel(selectedLanguage) ?: searchQuery
                    val specialistName = selectedSymptom?.localizedSpecialist(selectedLanguage)
                        ?: SymptomGuide.localizeSpecialty(selectedSpecialty.orEmpty(), selectedLanguage)

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("suggested_specialist_banner")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(22.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.suggestedSpecialist,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Text(
                                    text = specialistName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                if (symptomLabel.isNotBlank()) {
                                    Text(
                                        text = "${strings.suggestedBecause} $symptomLabel",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                            TextButton(onClick = { viewModel.clearSpecialtyFilter() }) {
                                Text(strings.clearFilter)
                            }
                        }
                    }
                }
            }

            // Sort + Transparent Formula Info Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        val sorts = listOf(
                            DoctorSortMode.TOP_RANKED to strings.sortTopRanked,
                            DoctorSortMode.NEAREST to strings.sortNearest,
                            DoctorSortMode.LOWEST_FEE to strings.sortLowestFee,
                            DoctorSortMode.MOST_EXPERIENCED to strings.sortExperience
                        )
                        sorts.forEach { (mode, label) ->
                            FilterChip(
                                selected = sortMode == mode,
                                onClick = { viewModel.setSortMode(mode) },
                                label = { Text(label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("sort_${mode.name.lowercase()}")
                            )
                        }
                    }

                    Surface(
                        onClick = { showGeneralFormulaDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("how_ranking_works_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Info,
                                contentDescription = strings.howRankingWorks,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = strings.howRankingWorks,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            when (val state = doctorsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        Text(
                            text = state.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
                is UiState.Success -> {
                    items(state.data, key = { it.doctor.id }) { item ->
                        DoctorCard(
                            item = item,
                            language = selectedLanguage,
                            onClick = { onOpenDoctorProfile(item.doctor.id) },
                            onScoreClick = { rankingDialogDoctor = item.doctor }
                        )
                    }
                }
            }
        }
    }
}
