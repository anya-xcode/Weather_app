package com.weathersnap.ui.weather

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.weathersnap.ui.components.WeatherInfoCard
import com.weathersnap.ui.theme.CardBorder
import com.weathersnap.ui.theme.DarkBackground
import com.weathersnap.ui.theme.DarkSurface
import com.weathersnap.ui.theme.DarkSurfaceVariant
import com.weathersnap.ui.theme.ErrorRed
import com.weathersnap.ui.theme.HeaderGradientEnd
import com.weathersnap.ui.theme.HeaderGradientStart
import com.weathersnap.ui.theme.OliveYellow
import com.weathersnap.ui.theme.SuccessGreen
import com.weathersnap.ui.theme.TextOnPrimary
import com.weathersnap.ui.theme.TextPrimary
import com.weathersnap.ui.theme.TextSecondary

@Composable
fun WeatherScreen(
    onCreateReport: (String) -> Unit,
    onViewReports: () -> Unit,
    viewModel: WeatherViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
    ) {
        // Header
        HeaderSection(onViewReports = onViewReports)

        Spacer(modifier = Modifier.height(16.dp))

        // Search section
        SearchSection(
            query = uiState.query,
            onQueryChange = viewModel::onQueryChange,
            onSearchClick = viewModel::onSearchClick,
            isLoading = uiState.isLoadingSuggestions
        )

        // City suggestions
        AnimatedVisibility(
            visible = uiState.showSuggestions && uiState.suggestions.isNotEmpty(),
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut() + slideOutVertically()
        ) {
            SuggestionsSection(
                suggestions = uiState.suggestions,
                onCitySelected = viewModel::onCitySelected
            )
        }

        // Error state
        AnimatedVisibility(
            visible = uiState.errorMessage != null,
            enter = fadeIn() + slideInVertically(),
            exit = fadeOut()
        ) {
            uiState.errorMessage?.let { error ->
                ErrorCard(message = error)
            }
        }

        // Loading state
        AnimatedVisibility(
            visible = uiState.isLoadingWeather,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(color = OliveYellow)
            }
        }

        // Weather result
        AnimatedVisibility(
            visible = uiState.weatherLoaded && uiState.weatherInfo != null && !uiState.isLoadingWeather,
            enter = fadeIn() + slideInVertically { it / 2 },
            exit = fadeOut()
        ) {
            uiState.weatherInfo?.let { weather ->
                Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                    Spacer(modifier = Modifier.height(16.dp))

                    WeatherInfoCard(weatherInfo = weather)

                    Spacer(modifier = Modifier.height(12.dp))

                    // Report readiness bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(DarkSurfaceVariant)
                            .border(0.5.dp, CardBorder, RoundedCornerShape(10.dp))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Report readiness",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Text(
                            text = "Camera and Room DB enabled",
                            style = MaterialTheme.typography.bodySmall,
                            color = SuccessGreen,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Create Report button
                    Button(
                        onClick = { onCreateReport(viewModel.getWeatherJson()) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(26.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OliveYellow,
                            contentColor = TextOnPrimary
                        )
                    ) {
                        Text(
                            text = "Create Report",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
private fun HeaderSection(onViewReports: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 20.dp, bottomEnd = 20.dp))
            .background(
                Brush.horizontalGradient(
                    colors = listOf(HeaderGradientStart, HeaderGradientEnd)
                )
            )
            .padding(horizontal = 20.dp, vertical = 18.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "WeatherSnap",
                style = MaterialTheme.typography.headlineMedium,
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Live weather reports with camera evidence",
                style = MaterialTheme.typography.bodySmall,
                color = TextPrimary.copy(alpha = 0.7f)
            )
        }
        Button(
            onClick = onViewReports,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = DarkSurface.copy(alpha = 0.8f),
                contentColor = OliveYellow
            )
        ) {
            Text("Reports", fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }
    }
}

@Composable
private fun SearchSection(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchClick: () -> Unit,
    isLoading: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(modifier = Modifier.weight(1f)) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                label = { Text("City") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = OliveYellow,
                    unfocusedBorderColor = CardBorder,
                    focusedLabelColor = OliveYellow,
                    unfocusedLabelColor = TextSecondary,
                    cursorColor = OliveYellow,
                    focusedTextColor = TextPrimary,
                    unfocusedTextColor = TextPrimary
                )
            )
            Text(
                text = "Enter more than 2 letters to start city suggestions.",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary,
                modifier = Modifier.padding(start = 4.dp, top = 4.dp),
                fontSize = 11.sp
            )
        }

        Button(
            onClick = onSearchClick,
            modifier = Modifier
                .padding(top = 8.dp)
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = OliveYellow,
                contentColor = TextOnPrimary
            ),
            enabled = query.length > 2
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    color = TextOnPrimary,
                    strokeWidth = 2.dp
                )
            } else {
                Text("Search", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SuggestionsSection(
    suggestions: List<com.weathersnap.domain.model.CityInfo>,
    onCitySelected: (com.weathersnap.domain.model.CityInfo) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(DarkSurface)
            .border(1.dp, CardBorder, RoundedCornerShape(12.dp))
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow
                )
            )
    ) {
        suggestions.forEachIndexed { index, city ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onCitySelected(city) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = city.displayName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        fontWeight = FontWeight.Medium
                    )
                    if (city.admin1.isNotBlank()) {
                        Text(
                            text = city.admin1,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
            if (index < suggestions.lastIndex) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .height(0.5.dp)
                        .background(CardBorder)
                )
            }
        }
    }
}

@Composable
private fun ErrorCard(message: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(ErrorRed.copy(alpha = 0.15f))
            .border(1.dp, ErrorRed.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
            .padding(16.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = ErrorRed
        )
    }
}
